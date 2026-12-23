create table book (
    id    bigint primary key,
    title text not null
);

create table review (
    id      bigint primary key,
    book_id bigint not null references book (id),
    text    text not null
);

insert into book values (1, 'Emma');
insert into review values
    (1, 1, 'Sharp'),
    (2, 1, 'Funny');
