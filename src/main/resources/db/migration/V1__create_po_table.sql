CREATE TABLE purchase_orders (
                                 id              UUID            PRIMARY KEY,
                                 po_number       VARCHAR(100)    NOT NULL UNIQUE,
                                 status          VARCHAR(50)     NOT NULL DEFAULT 'CREATED',
                                 total_quantity  INT,
                                 supplier_id     VARCHAR(100),
                                 created_at      TIMESTAMP,
                                 updated_at      TIMESTAMP
);

CREATE TABLE po_items (
                          id              UUID            PRIMARY KEY,
                          item_name       VARCHAR(255)    NOT NULL,
                          total_quantity  INT             NOT NULL,
                          unit_price      DECIMAL(10,2),
                          po_id           UUID            NOT NULL,
                          CONSTRAINT fk_po_items_po
                              FOREIGN KEY (po_id) REFERENCES purchase_orders(id)
                                  ON DELETE CASCADE
);

CREATE TABLE po_indent_mapping (
                                   id              UUID            PRIMARY KEY,
                                   indent_number   VARCHAR(100)    NOT NULL,
                                   po_id           UUID            NOT NULL,
                                   CONSTRAINT fk_po_mapping_po
                                       FOREIGN KEY (po_id) REFERENCES purchase_orders(id)
                                           ON DELETE CASCADE
);