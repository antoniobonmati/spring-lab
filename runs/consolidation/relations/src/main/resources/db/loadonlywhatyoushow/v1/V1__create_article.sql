create table article (
    id    bigint primary key,
    title text not null,
    body  text not null
);

-- Three articles, each with a body of 10,000 characters.
insert into article values
    (1, 'Coffee at home', repeat('word ', 2000)),
    (2, 'Grinding by hand', repeat('word ', 2000)),
    (3, 'Water matters', repeat('word ', 2000));
