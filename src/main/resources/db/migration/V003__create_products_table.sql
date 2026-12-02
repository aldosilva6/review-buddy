create sequence category_id_seq start with 100 increment by 50;

create table categories
(
    id         bigint    not null default nextval('category_id_seq'),
    name       text      not null,
    slug       text      not null,
    created_at timestamp not null default CURRENT_TIMESTAMP,
    updated_at timestamp,
    version    bigint    not null default 0,
    primary key (id),
    constraint categories_name_unique unique (name),
    constraint categories_slug_unique unique (slug)
);

insert into categories (id, name, slug, created_at) values
(1, 'Productivity', 'productivity', CURRENT_TIMESTAMP),
(2, 'Design', 'design', CURRENT_TIMESTAMP),
(3, 'Finance', 'finance', CURRENT_TIMESTAMP),
(4, 'Developer tools', 'developer-tools', CURRENT_TIMESTAMP),
(5, 'Writing', 'writing', CURRENT_TIMESTAMP),
(6, 'Logistics', 'logistics', CURRENT_TIMESTAMP);

create sequence product_id_seq start with 100 increment by 50;

create table products
(
    id              bigint    not null default nextval('product_id_seq'),
    maker_id        bigint    not null,
    category_id     bigint    not null,
    name            text      not null,
    tagline         text      not null,
    description     text      not null,
    website_url     text,
    cover_image_url text,
    created_at      timestamp not null default CURRENT_TIMESTAMP,
    updated_at      timestamp,
    version         bigint    not null default 0,
    primary key (id),
    constraint products_maker_fk foreign key (maker_id) references users (id),
    constraint products_category_fk foreign key (category_id) references categories (id)
);

insert into products (id, maker_id, category_id, name, tagline, description, website_url, cover_image_url, created_at) values
(1, 2, 1, 'TaskFlow', 'Minimalist task manager for small teams',
 'TaskFlow helps small teams plan sprints, assign tasks, and track progress without the clutter of heavyweight project management tools. Built-in keyboard shortcuts, recurring tasks, and a focused board view keep everyone moving without the busywork.',
 'https://taskflow.example.com', 'https://images.unsplash.com/photo-1611224923853-80b023f02d71?auto=format&fit=crop&w=600&h=320&q=70', CURRENT_TIMESTAMP - interval '11 days'),
(2, 2, 2, 'PixelNote', 'Visual note-taking app for designers',
 'PixelNote turns scattered sticky notes and screenshots into one visual canvas. Drag in references, annotate directly on images, and keep design feedback next to the work it is about.',
 'https://pixelnote.example.com', 'https://images.unsplash.com/photo-1586281380349-632531db7ed4?auto=format&fit=crop&w=600&h=320&q=70', CURRENT_TIMESTAMP - interval '10 days'),
(3, 2, 3, 'BudgetBee', 'Personal finance tracker with smart categorization',
 'BudgetBee automatically categorizes transactions, flags unusual spending, and shows where your money actually goes each month, without manual spreadsheet work.',
 'https://budgetbee.example.com', 'https://images.unsplash.com/photo-1554224155-6726b3ff858f?auto=format&fit=crop&w=600&h=320&q=70', CURRENT_TIMESTAMP - interval '9 days'),
(4, 2, 4, 'DevPulse', 'Uptime and performance monitoring for indie SaaS',
 'DevPulse pings your endpoints, tracks response times, and alerts you the moment something breaks, so solo founders do not need a full ops team to sleep at night.',
 'https://devpulse.example.com', 'https://images.unsplash.com/photo-1551288049-bebda4e38f71?auto=format&fit=crop&w=600&h=320&q=70', CURRENT_TIMESTAMP - interval '8 days'),
(5, 2, 5, 'Inkwell', 'Distraction-free writing app for bloggers',
 'Inkwell strips away formatting toolbars and distractions so bloggers can just write. A focus mode, satisfying typewriter sounds, and automatic drafts keep the words flowing from first line to published post.',
 'https://inkwell.example.com', 'https://images.unsplash.com/photo-1455390582262-044cdead277a?auto=format&fit=crop&w=600&h=320&q=70', CURRENT_TIMESTAMP - interval '7 days'),
(6, 2, 6, 'Routely', 'Route optimization for local delivery businesses',
 'Routely plans the fastest delivery routes across your whole fleet each morning, cutting fuel costs and getting drivers home earlier.',
 'https://routely.example.com', 'https://images.unsplash.com/photo-1601584115197-04ecc0da31d7?auto=format&fit=crop&w=600&h=320&q=70', CURRENT_TIMESTAMP - interval '6 days'),
(7, 2, 1, 'SprintBoard', 'Kanban boards built for async teams',
 'SprintBoard keeps distributed teams aligned with lightweight kanban boards, async status updates, and daily digest emails instead of another meeting.',
 'https://sprintboard.example.com', 'https://images.unsplash.com/photo-1611224923853-80b023f02d71?auto=format&fit=crop&w=600&h=320&q=70', CURRENT_TIMESTAMP - interval '5 days'),
(8, 2, 2, 'InkSketch', 'Quick visual mockups for product reviews',
 'InkSketch lets product teams sketch quick UI mockups and gather visual feedback before a single line of code is written.',
 'https://inksketch.example.com', 'https://images.unsplash.com/photo-1586281380349-632531db7ed4?auto=format&fit=crop&w=600&h=320&q=70', CURRENT_TIMESTAMP - interval '4 days'),
(9, 2, 3, 'CoinJar', 'Shared budgeting for small households',
 'CoinJar helps couples and roommates split shared expenses, set joint savings goals, and see a combined view of household spending.',
 'https://coinjar.example.com', 'https://images.unsplash.com/photo-1554224155-6726b3ff858f?auto=format&fit=crop&w=600&h=320&q=70', CURRENT_TIMESTAMP - interval '3 days'),
(10, 2, 4, 'UptimeHawk', 'Status pages and alerting for solo founders',
 'UptimeHawk gives solo founders a public status page and instant alerts, so outages get caught and communicated before customers notice.',
 'https://uptimehawk.example.com', 'https://images.unsplash.com/photo-1551288049-bebda4e38f71?auto=format&fit=crop&w=600&h=320&q=70', CURRENT_TIMESTAMP - interval '2 days'),
(11, 2, 5, 'DraftLine', 'Outline-first writing for long-form content',
 'DraftLine starts every piece from a collapsible outline, so long-form writers can restructure whole sections without losing their place in the draft.',
 'https://draftline.example.com', 'https://images.unsplash.com/photo-1455390582262-044cdead277a?auto=format&fit=crop&w=600&h=320&q=70', CURRENT_TIMESTAMP - interval '1 days'),
(12, 2, 6, 'FleetRoute', 'Dispatch and route planning for courier teams',
 'FleetRoute assigns stops to drivers automatically and replans on the fly when a delivery window slips, keeping courier teams on schedule.',
 'https://fleetroute.example.com', 'https://images.unsplash.com/photo-1601584115197-04ecc0da31d7?auto=format&fit=crop&w=600&h=320&q=70', CURRENT_TIMESTAMP);
