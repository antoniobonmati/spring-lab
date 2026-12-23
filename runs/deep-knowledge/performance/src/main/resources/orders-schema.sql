create table customer (id int primary key, name varchar(40) not null);
create table purchase_order (id int primary key, item varchar(40) not null, customer_id int not null references customer);
insert into customer (id, name) values (1, 'Ana'), (2, 'Ben'), (3, 'Cleo'), (4, 'Dan'), (5, 'Eve');
insert into purchase_order (id, item, customer_id) values
  (1, 'coffee', 1), (2, 'tea', 2), (3, 'cake', 3), (4, 'juice', 4), (5, 'bread', 5);
