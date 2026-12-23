create table book (
    title text primary key check (title <> '')
);
