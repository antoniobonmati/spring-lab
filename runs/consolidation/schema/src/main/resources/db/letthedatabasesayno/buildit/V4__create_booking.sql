create table booking (
    id   bigint primary key
         generated always as identity,
    seat text not null unique
);
