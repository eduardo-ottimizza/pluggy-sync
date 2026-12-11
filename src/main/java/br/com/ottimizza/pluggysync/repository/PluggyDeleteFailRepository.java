package br.com.ottimizza.pluggysync.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import br.com.ottimizza.pluggysync.entity.PluggyDeleteFail;

public interface PluggyDeleteFailRepository extends JpaRepository<PluggyDeleteFail, Long> {
}
