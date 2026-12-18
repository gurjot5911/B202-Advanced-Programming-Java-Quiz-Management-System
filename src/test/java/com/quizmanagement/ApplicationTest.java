package com.quizmanagement;
import com.quizmanagement.model.*;
import com.quizmanagement.repository.*;
import com.quizmanagement.service.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class ApplicationTest {
 @TempDir Path folder;
 Database db;UserService users;QuizRepository repo;QuizService quizzes;ResultService results;User admin,student;
 @BeforeEach void setup(){
  db=new Database(folder.resolve("test.db"));users=new UserService(db);repo=new QuizRepository(db);quizzes=new QuizService(repo);results=new ResultService(db);
  users.register("Admin","admin","password123".toCharArray(),true);users.register("Student","student","password123".toCharArray(),false);
  admin=users.login("admin","password123".toCharArray());student=users.login("student","password123".toCharArray());
 }
 @Test void authenticationAndRoles(){
  assertTrue(admin.isAdmin());assertFalse(student.isAdmin());assertFalse(users.needsAdmin());
  assertThrows(IllegalArgumentException.class,()->users.login("admin","incorrect".toCharArray()));
  assertThrows(IllegalArgumentException.class,()->users.register("Duplicate","ADMIN","password123".toCharArray(),false));
  assertThrows(IllegalArgumentException.class,()->users.register("Admin2","admin2","password123".toCharArray(),true));
  assertThrows(IllegalArgumentException.class,()->quizzes.category(student,null,"Forbidden"));
 }
 @Test void completeLifecycle(){
  quizzes.category(admin,null,"Java");long id=quizzes.save(admin,0,"Basics","Java",5,false);
  assertThrows(IllegalArgumentException.class,()->quizzes.save(admin,id,"Basics","Java",5,true));
  quizzes.question(admin,id,new MCQQuestion(0,"Which is a class?",List.of("String","int","boolean","char"),0,3));
  quizzes.question(admin,id,new TrueFalseQuestion(0,"Java supports inheritance.",0,2));quizzes.save(admin,id,"Basics","Java",5,true);
  Quiz session=quizzes.start(student,id);assertEquals(2,session.questions().size());
  Map<Long,Integer> answers=new HashMap<>();session.questions().forEach(q->answers.put(q.getId(),q.getCorrect()));
  long attempt=results.submit(student,session,answers);assertEquals(5,results.history(student).getFirst().score());
  assertEquals(0,ResultService.score(session,Map.of()));quizzes.delete(admin,id);
  assertTrue(repo.findAll().isEmpty());assertTrue(results.review(student,attempt).contains("Which is a class?"));
  assertEquals(1,new ResultService(new Database(folder.resolve("test.db"))).history(student).size());
  users.register("Other","other","password123".toCharArray(),false);User other=users.login("other","password123".toCharArray());
  assertTrue(results.history(other).isEmpty());assertThrows(IllegalArgumentException.class,()->results.review(other,attempt));
 }
 @Test void editing(){
  quizzes.category(admin,null,"Old");long id=quizzes.save(admin,0,"Test","Old",1,false);
  quizzes.question(admin,id,new TrueFalseQuestion(0,"Original",0,1));Question q=repo.findById(id).questions().getFirst();
  quizzes.question(admin,id,new MCQQuestion(q.getId(),"Updated",List.of("A","B","C","D"),2,4));assertEquals("MCQ",repo.findById(id).questions().getFirst().getType());
  quizzes.category(admin,"Old","New");assertEquals("New",repo.findById(id).category());assertThrows(IllegalArgumentException.class,()->quizzes.deleteCategory(admin,"New"));
  quizzes.save(admin,id,"Test","New",1,true);quizzes.deleteQuestion(admin,q.getId());assertFalse(repo.findById(id).published());
  assertThrows(IllegalArgumentException.class,()->quizzes.start(student,id));
 }
 @Test void scoringAndValidation(){
  Question mcq=new MCQQuestion(1,"Select",List.of("A","B","C","D"),1,3),tf=new TrueFalseQuestion(2,"True?",0,2);
  Quiz quiz=new Quiz(1,"Test","General",1,true,List.of(mcq,tf));
  assertEquals(3,ResultService.score(quiz,Map.of(1L,1,2L,1)));assertFalse(tf.checkAnswer(null));assertFalse(mcq.checkAnswer(8));
  assertThrows(IllegalArgumentException.class,()->new TrueFalseQuestion(1,"",0,1));
  assertThrows(IllegalArgumentException.class,()->new MCQQuestion(1,"Bad",List.of("A","A","C","D"),0,1));
 }
}
