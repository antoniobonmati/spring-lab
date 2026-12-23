create table orders (
    id       bigint primary key,
    customer text not null
);

create table order_line (
    id       bigint primary key,
    order_id bigint not null references orders (id),
    product  text not null
);

insert into orders values (1, 'Ana');
insert into order_line values
    (1, 1, 'Coffee'),
    (2, 1, 'Filters'),
    (3, 1, 'Mug');
