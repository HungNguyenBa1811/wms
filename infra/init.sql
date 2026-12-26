-- Local Docker user created by the MySQL image. Escape '_' in database-level grants.
GRANT ALL PRIVILEGES ON `wms\_identity`.* TO 'wms'@'%';
GRANT ALL PRIVILEGES ON `wms\_catalog`.* TO 'wms'@'%';
GRANT ALL PRIVILEGES ON `wms\_inventory`.* TO 'wms'@'%';
GRANT ALL PRIVILEGES ON `wms\_purchasing`.* TO 'wms'@'%';
GRANT ALL PRIVILEGES ON `wms\_identity\_test`.* TO 'wms'@'%';
GRANT ALL PRIVILEGES ON `wms\_catalog\_test`.* TO 'wms'@'%';
GRANT ALL PRIVILEGES ON `wms\_inventory\_test`.* TO 'wms'@'%';
GRANT ALL PRIVILEGES ON `wms\_purchasing\_test`.* TO 'wms'@'%';
