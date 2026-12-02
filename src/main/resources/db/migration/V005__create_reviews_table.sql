create sequence review_id_seq start with 100 increment by 50;

create table reviews
(
    id          bigint    not null default nextval('review_id_seq'),
    product_id  bigint    not null,
    reviewer_id bigint    not null,
    rating      integer   not null,
    liked       text      not null,
    improved    text      not null,
    created_at  timestamp not null default CURRENT_TIMESTAMP,
    updated_at  timestamp,
    version     bigint    not null default 0,
    primary key (id),
    constraint reviews_product_fk foreign key (product_id) references products (id),
    constraint reviews_reviewer_fk foreign key (reviewer_id) references users (id),
    constraint reviews_rating_range check (rating between 1 and 5),
    constraint reviews_one_per_reviewer unique (product_id, reviewer_id)
);
