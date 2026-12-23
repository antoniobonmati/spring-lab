create table book (
    id       bigint primary key,
    borrower text
);

create table member (
    name    text primary key,
    loans   int not null,
    blocked boolean not null
);

insert into book (id) values (1);
insert into member values ('Cleo', 0, true);
