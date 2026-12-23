create table concert (id int primary key, free int not null);
create table ticket (owner text not null);
insert into concert (id, free) values (1, 1);
