create table message (id varchar(40) primary key, customer varchar(40) not null, points int not null, done boolean not null default false);
create table account (customer varchar(40) primary key, points int not null check (points >= 0));
create table handled (id varchar(40) primary key);
insert into message (id, customer, points) values ('order-7', 'ana', 10);
insert into account (customer, points) values ('ana', 0);
