create table account (
    owner   text primary key,
    balance int not null check (balance >= 0),
    open    boolean not null
);

insert into account values
    ('Ana', 100, true),
    ('Ben', 50, false);
