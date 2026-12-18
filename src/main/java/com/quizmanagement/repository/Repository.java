package com.quizmanagement.repository;
import java.util.List;
public interface Repository<T>{List<T> findAll(); T findById(long id);}
