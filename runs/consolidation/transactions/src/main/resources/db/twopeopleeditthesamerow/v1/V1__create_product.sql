create table product (
    id      bigint primary key,
    name    text   not null,
    price   int    not null,
    version bigint not null default 0
);

insert into product (id, name, price) values (1, 'Mug', 10);
