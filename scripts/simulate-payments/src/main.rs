use std::collections::BTreeMap;
use std::process::exit;
use std::time::{Duration, Instant};

const PAYMENT: &str = r#"{
  "key": "testepix@celcoin.com.br",
  "amount": 2.50,
  "remittanceInformation": "load script",
  "debitParty": {"account": "3794245", "branch": "30", "taxId": "13935893000109", "accountType": "CACC", "name": "IS2B"}
}"#;

const USAGE: &str = "usage: simulate-payments [--url http://localhost:8080] [--rps 1000] [--seconds 10] [--threads 4]";

struct Args {
    url: String,
    rps: u64,
    seconds: u64,
    threads: usize,
}

struct Outcome {
    status: String,
    latency: Duration,
    lag: Duration,
}

fn parse_args() -> Args {
    let mut args = Args {
        url: "http://192.168.67.2:30080".to_string(),
        rps: 1500,
        seconds: 10,
        threads: 4,
    };
    let raw: Vec<String> = std::env::args().skip(1).collect();
    for pair in raw.chunks(2) {
        let value = pair.get(1).unwrap_or_else(|| fail(&format!("missing value for {}", pair[0])));
        match pair[0].as_str() {
            "--url" => args.url = value.clone(),
            "--rps" => args.rps = positive(value),
            "--seconds" => args.seconds = positive(value),
            "--threads" => args.threads = positive(value) as usize,
            other => fail(&format!("unknown option {other}")),
        }
    }
    args
}

fn positive(value: &str) -> u64 {
    match value.parse::<u64>() {
        Ok(n) if n > 0 => n,
        _ => fail(&format!("expected a positive number, got {value}")),
    }
}

fn fail(message: &str) -> ! {
    eprintln!("{message}\n{USAGE}");
    exit(2);
}

fn main() {
    let args = parse_args();
    let runtime = tokio::runtime::Builder::new_multi_thread()
        .worker_threads(args.threads)
        .max_blocking_threads(1)
        .enable_all()
        .build()
        .expect("failed to start tokio runtime");
    let all_ok = runtime.block_on(run(args));
    exit(if all_ok { 0 } else { 1 });
}

async fn run(args: Args) -> bool {
    let url = format!("{}/pix/pay/simulate", args.url.trim_end_matches('/'));
    let total = args.rps * args.seconds;
    let interval = Duration::from_secs_f64(1.0 / args.rps as f64);
    let client = reqwest::Client::builder()
        .timeout(Duration::from_secs(30))
        .build()
        .expect("failed to build HTTP client");

    println!(
        "Sending {total} requests to {url} at {} req/s for {}s on {} worker threads...",
        args.rps, args.seconds, args.threads
    );

    let start = Instant::now();
    let mut handles = Vec::with_capacity(total as usize);
    for i in 0..total {
        let scheduled = start + interval.mul_f64(i as f64);
        tokio::time::sleep_until(scheduled.into()).await;
        let client = client.clone();
        let url = url.clone();
        handles.push(tokio::spawn(async move {
            let sent = Instant::now();
            let response = client
                .post(&url)
                .header("Content-Type", "application/json")
                .body(PAYMENT)
                .send()
                .await;
            let status = match response {
                Ok(response) => response.status().as_u16().to_string(),
                Err(error) if error.is_timeout() => "timeout".to_string(),
                Err(error) if error.is_connect() => "connect_error".to_string(),
                Err(_) => "error".to_string(),
            };
            Outcome {
                status,
                latency: sent.elapsed(),
                lag: sent.saturating_duration_since(scheduled),
            }
        }));
    }
    let sending_took = start.elapsed();

    let mut outcomes = Vec::with_capacity(handles.len());
    for handle in handles {
        outcomes.push(handle.await.expect("request task panicked"));
    }
    let elapsed = start.elapsed();

    let mut statuses: BTreeMap<String, usize> = BTreeMap::new();
    for outcome in &outcomes {
        *statuses.entry(outcome.status.clone()).or_default() += 1;
    }
    let ok: usize = statuses.iter().filter(|(status, _)| status.starts_with('2')).map(|(_, count)| count).sum();
    let mut latencies: Vec<Duration> = outcomes.iter().map(|o| o.latency).collect();
    let mut lags: Vec<Duration> = outcomes.iter().map(|o| o.lag).collect();
    latencies.sort();
    lags.sort();

    println!(
        "
===== Pix simulate load =====
sent:        {total} requests in {:.2}s (target {}s)
finished in: {:.2}s ({:.0} req/s completed)
statuses:    {statuses:?}
latency ms:  p50={}  p95={}  p99={}  max={}
client lag:  p95={} ms  max={} ms
=============================",
        sending_took.as_secs_f64(),
        args.seconds,
        elapsed.as_secs_f64(),
        total as f64 / elapsed.as_secs_f64(),
        percentile(&latencies, 50).as_millis(),
        percentile(&latencies, 95).as_millis(),
        percentile(&latencies, 99).as_millis(),
        latencies.last().unwrap().as_millis(),
        percentile(&lags, 95).as_millis(),
        lags.last().unwrap().as_millis(),
    );

    if percentile(&lags, 95) > Duration::from_millis(100) {
        println!("Client lag is high: this tool, not the API, is the bottleneck. Raise --threads.");
    }

    ok == outcomes.len()
}

fn percentile(sorted: &[Duration], p: usize) -> Duration {
    let index = ((p as f64 / 100.0 * sorted.len() as f64).round() as usize).saturating_sub(1);
    sorted[index.min(sorted.len() - 1)]
}
