package com.example.requests;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class ApplicationRepository {
    private final JdbcClient jdbc;

    public ApplicationRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Long findOdooId(long apiId) {
        return jdbc.sql("""
                SELECT odoo_id
                FROM application_links
                WHERE api_id = :apiId
                """)
                .param("apiId", apiId)
                .query(Long.class)
                .optional()
                .orElse(null);
    }
    public Long insertIfAbsent(long apiId) {
    return jdbc.sql("""
            INSERT INTO application_links (api_id)
            VALUES (:apiId)
            ON CONFLICT (api_id) DO NOTHING
            RETURNING odoo_id
            """)
            .param("apiId", apiId)
            .query(Long.class)
            .optional()
            .orElse(null);
}


public Long updateOdooId(long apiId, long odooId) {
    return jdbc.sql("""
            UPDATE application_links
            SET odoo_id = :odooId
            WHERE api_id = :apiId
            RETURNING odoo_id
            """)
            .param("apiId", apiId)
            .param("odooId", odooId)
            .query(Long.class)
            .optional()
            .orElse(null);
}

public int deleteByApiId(long apiId) {
    return jdbc.sql("""
            DELETE FROM application_links
            WHERE api_id = :apiId
            """)
            .param("apiId", apiId)
            .update();
}
}