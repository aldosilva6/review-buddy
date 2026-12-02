create sequence product_summary_id_seq start with 100 increment by 50;

create table product_summaries
(
    id               bigint    not null default nextval('product_summary_id_seq'),
    product_id       bigint    not null,
    liked_summary    text      not null,
    improved_summary text      not null,
    review_count     integer   not null,
    created_at       timestamp not null default CURRENT_TIMESTAMP,
    updated_at       timestamp,
    version          bigint    not null default 0,
    primary key (id),
    constraint product_summaries_product_fk foreign key (product_id) references products (id),
    constraint product_summaries_one_per_product unique (product_id)
);
