create table if not exists orders (id int generated always as identity primary key, item varchar(40) not null);
create table if not exists outbox (id int generated always as identity primary key, item varchar(40) not null, sent boolean default false not null);
