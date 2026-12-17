INSERT INTO clientes(nombre,email,pais) VALUES ('Cliente Demo','demo@example.com','DO') ON CONFLICT(email) DO NOTHING;
