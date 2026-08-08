package com.example.learningplatform.repository;

import com.example.learningplatform.entity.User;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

	Optional<User> findByUsername(String username);
	
	// 🎯 透過 User 表中的 teacher_id 欄位反向查詢帳號資訊
    Optional<User> findByTeacherId(Long teacherId);
}
