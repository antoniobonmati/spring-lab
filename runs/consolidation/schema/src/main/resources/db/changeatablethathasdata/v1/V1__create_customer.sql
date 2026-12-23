create table customer (
    id   bigint primary key
         generated always as identity,
    name text not null,
    city text not null
);
