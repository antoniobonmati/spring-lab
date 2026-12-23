-- The prodcuts of the shop.
create table product (
    id   bigint primary key
         generated always as identity,
    name text not null,
    price numeric(10, 2)
);
