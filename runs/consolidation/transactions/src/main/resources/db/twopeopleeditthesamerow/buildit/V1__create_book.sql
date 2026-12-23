create table book (
    id      bigint primary key,
    title   text   not null,
    version bigint not null default 0
);

insert into book (id, title) values (1, 'Emma');
