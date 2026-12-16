package com.queue.queue;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ReceptionistRepo extends JpaRepository<Receptionist,Long> { Optional<Receptionist> findByEmail(String email); }

