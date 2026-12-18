package com.quizmanagement.repository;

import java.sql.*;
import java.nio.file.*;

/** Opens short-lived connections with foreign key enforcement enabled. */
public final class Database {
 private final String url;
 public Database(Path path){
  try{if(path.toAbsolutePath().getParent()!=null)Files.createDirectories(path.toAbsolutePath().getParent());}
  catch(Exception e){throw new IllegalStateException("Cannot create database folder.",e);}
  url="jdbc:sqlite:"+path.toAbsolutePath();
  try(Connection c=open();Statement s=c.createStatement()){
   s.executeUpdate("CREATE TABLE IF NOT EXISTS users(id INTEGER PRIMARY KEY,name TEXT NOT NULL,username TEXT NOT NULL UNIQUE COLLATE NOCASE,password TEXT NOT NULL,role TEXT NOT NULL CHECK(role IN ('ADMIN','STUDENT')))");
   s.executeUpdate("CREATE TABLE IF NOT EXISTS categories(id INTEGER PRIMARY KEY,name TEXT NOT NULL UNIQUE COLLATE NOCASE)");
   s.executeUpdate("CREATE TABLE IF NOT EXISTS quizzes(id INTEGER PRIMARY KEY,title TEXT NOT NULL,category_id INTEGER NOT NULL REFERENCES categories(id),minutes INTEGER NOT NULL CHECK(minutes BETWEEN 1 AND 180),published INTEGER NOT NULL DEFAULT 0)");
   s.executeUpdate("CREATE TABLE IF NOT EXISTS questions(id INTEGER PRIMARY KEY,quiz_id INTEGER NOT NULL REFERENCES quizzes(id) ON DELETE CASCADE,text TEXT NOT NULL,type TEXT NOT NULL,marks INTEGER NOT NULL)");
   s.executeUpdate("CREATE TABLE IF NOT EXISTS options(id INTEGER PRIMARY KEY,question_id INTEGER NOT NULL REFERENCES questions(id) ON DELETE CASCADE,position INTEGER NOT NULL,text TEXT NOT NULL,correct INTEGER NOT NULL)");
   s.executeUpdate("CREATE TABLE IF NOT EXISTS attempts(id INTEGER PRIMARY KEY,user_id INTEGER NOT NULL REFERENCES users(id),quiz_title TEXT NOT NULL,score INTEGER NOT NULL,total INTEGER NOT NULL,submitted TEXT NOT NULL)");
   s.executeUpdate("CREATE TABLE IF NOT EXISTS answers(id INTEGER PRIMARY KEY,attempt_id INTEGER NOT NULL REFERENCES attempts(id) ON DELETE CASCADE,question_text TEXT NOT NULL,selected_text TEXT NOT NULL,correct_text TEXT NOT NULL,earned INTEGER NOT NULL,marks INTEGER NOT NULL)");
  }catch(SQLException e){throw failure(e);}
 }
 public Connection open()throws SQLException{Connection c=DriverManager.getConnection(url);try(Statement s=c.createStatement()){s.execute("PRAGMA foreign_keys=ON");s.execute("PRAGMA busy_timeout=5000");}return c;}
 public static IllegalStateException failure(SQLException e){return new IllegalStateException("Database operation failed: "+e.getMessage(),e);}
 public static long insert(Connection c,String sql,Object... values)throws SQLException{try(PreparedStatement p=c.prepareStatement(sql,Statement.RETURN_GENERATED_KEYS)){bind(p,values);p.executeUpdate();try(ResultSet r=p.getGeneratedKeys()){if(r.next())return r.getLong(1);throw new SQLException("No generated ID.");}}}
 public static void execute(Connection c,String sql,Object... values)throws SQLException{try(PreparedStatement p=c.prepareStatement(sql)){bind(p,values);p.executeUpdate();}}
 public static void bind(PreparedStatement p,Object... values)throws SQLException{for(int i=0;i<values.length;i++)p.setObject(i+1,values[i]);}
}
