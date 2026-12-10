package br.com.ottimizza.pluggysync.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import br.com.ottimizza.pluggysync.entity.PluggyConnection;

public interface PluggyConnectionRepository extends JpaRepository<PluggyConnection, String> {

    List<PluggyConnection> findByClientUserId(String clientUserId);
}
