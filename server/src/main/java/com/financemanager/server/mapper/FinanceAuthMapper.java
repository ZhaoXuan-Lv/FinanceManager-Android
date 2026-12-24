package com.financemanager.server.mapper;

import com.financemanager.server.entity.FinanceUser;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface FinanceAuthMapper {

    @Select("SELECT id, username, password, create_time FROM t_finance_user WHERE username = #{username} LIMIT 1")
    FinanceUser findByUsername(@Param("username") String username);

    @Select("SELECT id, username, password, create_time FROM t_finance_user WHERE id = #{id} LIMIT 1")
    FinanceUser findById(@Param("id") Long id);

    @Select("SELECT COUNT(*) FROM t_finance_user WHERE username = #{username}")
    int countByUsername(@Param("username") String username);

    @Insert("INSERT INTO t_finance_user (username, password) VALUES (#{username}, #{password})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(FinanceUser user);

    @Insert("INSERT INTO t_finance_session (token_hash, user_id, expires_at) " +
            "VALUES (#{tokenHash}, #{userId}, DATE_ADD(NOW(), INTERVAL 30 DAY))")
    int insertSession(@Param("tokenHash") String tokenHash, @Param("userId") Long userId);

    @Select("SELECT user_id FROM t_finance_session WHERE token_hash = #{tokenHash} AND expires_at > NOW()")
    Long findUserIdByTokenHash(@Param("tokenHash") String tokenHash);

    @Delete("DELETE FROM t_finance_session WHERE token_hash = #{tokenHash}")
    int deleteSession(@Param("tokenHash") String tokenHash);

    @Delete("DELETE FROM t_finance_session WHERE user_id = #{userId}")
    int deleteSessionsByUser(@Param("userId") Long userId);

    @Delete("DELETE FROM t_finance_session WHERE expires_at <= NOW()")
    int deleteExpiredSessions();
}
