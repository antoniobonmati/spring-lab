create table orders (
    id      bigint primary key
            generated always as identity,
    product text not null
);
