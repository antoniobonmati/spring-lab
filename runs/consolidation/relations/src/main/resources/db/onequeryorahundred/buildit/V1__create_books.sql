create table author (
    id   bigint primary key,
    name text not null
);

create table book (
    id        bigint primary key,
    title     text not null,
    author_id bigint not null references author (id)
);

insert into author values (1, 'Austen'), (2, 'Borges'), (3, 'Calvino');
insert into book values (1, 'Emma', 1), (2, 'Ficciones', 2), (3, 'Marcovaldo', 3);
