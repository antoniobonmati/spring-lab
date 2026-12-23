create table orders (id int generated always as identity primary key, item varchar(40) not null);
create table outbox (id int generated always as identity primary key, item varchar(40) not null, sent boolean default false not null);
