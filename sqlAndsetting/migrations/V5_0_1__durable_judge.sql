-- Apply once before enabling durable judging. Re-running preserves in-flight jobs.
CREATE TABLE IF NOT EXISTS judge_task (
  submit_id BIGINT UNSIGNED NOT NULL PRIMARY KEY,
  generation INT NOT NULL,
  contest TINYINT NOT NULL,
  trace_id CHAR(32) NOT NULL,
  state VARCHAR(12) NOT NULL DEFAULT 'READY',
  attempt INT NOT NULL DEFAULT 0,
  node_id INT NULL,
  lease_id CHAR(32) NULL,
  lease_until DATETIME(3) NULL,
  next_run_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  error_type VARCHAR(64) NULL,
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  INDEX ready_queue (state, contest, next_run_at, submit_id),
  INDEX expired_leases (state, lease_until)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS contest_rank_revision (
  cid BIGINT UNSIGNED PRIMARY KEY,
  revision BIGINT UNSIGNED NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
