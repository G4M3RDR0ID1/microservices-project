-- Dados iniciais do inventory-service
-- Inseridos após o Hibernate criar as tabelas (defer-datasource-initialization: true)

INSERT INTO products (id, name, description, price) VALUES
    (1, 'Notebook Dell Inspiron', 'Notebook 15 polegadas, 16GB RAM, 512GB SSD', 3500.00),
    (2, 'Mouse Logitech MX Master', 'Mouse sem fio, ergonômico, 7 botões', 450.00),
    (3, 'Teclado Mecânico HyperX', 'Teclado mecânico RGB, switches Red', 800.00);

-- produto-1: 100 unidades, produto-2: 50 unidades, produto-3: 0 unidades (sem estoque)
INSERT INTO stock (id, product_id, quantity) VALUES
    (1, 1, 100),
    (2, 2, 50),
    (3, 3, 0);
