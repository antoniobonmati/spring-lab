create table book (
    id    bigint primary key,
    title text not null
);

create table review (
    id      bigint primary key
            generated always as identity,
    book_id bigint not null references book (id),
    text    text not null
);

insert into book values (1, 'Emma');
