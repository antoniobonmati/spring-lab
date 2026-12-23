create table author (
    id int primary key,
    name varchar(40),
    email varchar(60) unique
);
create table book (
    id int primary key,
    author_id int not null references author (id),
    title varchar(40)
);
insert into author (id, name, email)
values (1, 'Anna', 'anna@example.com');
