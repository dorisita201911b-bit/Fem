@echo off
set "MYSQL_JAR=C:\temp\mysql.jar"
set "JAVA_CLASS=C:\temp\EjecutarTablasFirmas.java"

mkdir C:\temp 2>NUL
copy /Y "C:\Users\Doris López\.m2\repository\com\mysql\mysql-connector-j\8.4.0\mysql-connector-j-8.4.0.jar" "%MYSQL_JAR%" >NUL
javac -cp "%MYSQL_JAR%" "%JAVA_CLASS%"
if errorlevel 1 exit /b 1
java -cp "C:\temp;%MYSQL_JAR%" EjecutarTablasFirmas
