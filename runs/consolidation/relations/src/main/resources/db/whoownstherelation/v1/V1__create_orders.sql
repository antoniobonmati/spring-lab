create table orders (
    id       bigint primary key,
    customer text not null
);

create table order_line (
    id       bigint primary key
             generated always as identity,
    order_id bigint references orders (id),
    product  text not null
);

insert into orders values (1, 'Ana');
insert into order_line (order_id, product) values
    (1, 'Coffee'),
    (1, 'Filters'),
    (1, 'Mug');
