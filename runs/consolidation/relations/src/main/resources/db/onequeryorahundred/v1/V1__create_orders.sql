create table customer (
    id   bigint primary key,
    name text not null
);

create table orders (
    id          bigint primary key,
    customer_id bigint not null references customer (id)
);

-- A hundred customers, with one order each.
insert into customer
    select n, 'Customer ' || n from generate_series(1, 100) n;
insert into orders
    select n, n from generate_series(1, 100) n;
