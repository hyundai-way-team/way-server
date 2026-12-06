package com.hyundai.way.domain.driver.repository;

import com.hyundai.way.domain.driver.domain.DriverAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DriverAccountRepository extends JpaRepository<DriverAccount, Long> {
}
