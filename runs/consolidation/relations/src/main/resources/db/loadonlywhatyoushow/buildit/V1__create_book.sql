create table book (
    id      bigint primary key,
    title   text not null,
    summary text not null
);

insert into book values
    (1, 'Emma', 'A long summary of Emma'),
    (2, 'Ficciones', 'A long summary of Ficciones');
