import fs from "node:fs";

const source = "C:\\Users\\Doris López\\.m2\\repository\\com\\mysql\\mysql-connector-j\\8.4.0\\mysql-connector-j-8.4.0.jar";
fs.copyFileSync(source, "C:\\temp\\mysql.jar");
console.log("Driver JDBC copiado");
