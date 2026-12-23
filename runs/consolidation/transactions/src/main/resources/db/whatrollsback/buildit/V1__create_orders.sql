create table orders (
    id      bigint primary key
            generated always as identity,
    product text not null
);

create table stock (
    product text primary key,
    units   int not null
);

insert into stock values ('Mug', 0);
