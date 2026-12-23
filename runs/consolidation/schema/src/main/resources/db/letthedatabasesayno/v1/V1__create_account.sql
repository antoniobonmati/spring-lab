create table account (
    id    bigint primary key
          generated always as identity,
    email text not null
);
