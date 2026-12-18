package com.quizmanagement.service;
import com.quizmanagement.repository.*;
import com.quizmanagement.model.*;
import java.sql.*;
import static com.quizmanagement.repository.Database.*;
public final class UserService{
 private final Database db;
 public UserService(Database db){this.db=db;}
 public boolean needsAdmin(){try(Connection c=db.open();Statement s=c.createStatement();ResultSet r=s.executeQuery("SELECT COUNT(*) FROM users WHERE role='ADMIN'")){return r.next()&&r.getInt(1)==0;}catch(SQLException e){throw failure(e);}}
 public void register(String name,String username,char[] password,boolean admin){
  if(name.isBlank()||name.length()>80)throw new IllegalArgumentException("Name is required (maximum 80 characters).");
  if(!username.matches("[A-Za-z0-9_]{3,30}"))throw new IllegalArgumentException("Username must contain 3–30 letters, digits or underscores.");
  if(password.length<8)throw new IllegalArgumentException("Password must contain at least 8 characters.");
  if(admin&&!needsAdmin())throw new IllegalArgumentException("An administrator already exists.");
  try(Connection c=db.open()){execute(c,"INSERT INTO users(name,username,password,role) VALUES(?,?,?,?)",name.strip(),username,Passwords.hash(password),admin?"ADMIN":"STUDENT");}
  catch(SQLException e){if(e.getErrorCode()==19)throw new IllegalArgumentException("Username is already taken.");throw failure(e);}
 }
 public User login(String username,char[] password){
  try(Connection c=db.open();PreparedStatement p=c.prepareStatement("SELECT * FROM users WHERE username=?")){p.setString(1,username.strip());try(ResultSet r=p.executeQuery()){
   if(r.next()&&Passwords.verify(password,r.getString("password")))return r.getString("role").equals("ADMIN")?new Admin(r.getLong("id"),r.getString("name")):new Student(r.getLong("id"),r.getString("name"));
   throw new IllegalArgumentException("Incorrect username or password.");
  }}catch(SQLException e){throw failure(e);}
 }
}
