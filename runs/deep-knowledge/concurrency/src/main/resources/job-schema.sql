create table if not exists job_run (
    job text,
    day date,
    primary key (job, day)
);
