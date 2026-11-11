package com.cinebot.schedule.infra;

import java.io.Serializable;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalTime;
import java.util.Objects;
import org.hibernate.engine.spi.SharedSessionContractImplementor;
import org.hibernate.usertype.UserType;

/**
 * Wall-clock {@code time} without the JDBC timezone shift applied to {@link LocalTime}
 * ({@code hibernate.jdbc.time_zone} is UTC). A template at 19:30 must stay 19:30 in the database.
 */
public class WallClockTimeType implements UserType<LocalTime> {

    @Override
    public int getSqlType() {
        return Types.TIME;
    }

    @Override
    public Class<LocalTime> returnedClass() {
        return LocalTime.class;
    }

    @Override
    public boolean equals(LocalTime x, LocalTime y) {
        return Objects.equals(x, y);
    }

    @Override
    public int hashCode(LocalTime x) {
        return Objects.hashCode(x);
    }

    @Override
    public LocalTime nullSafeGet(ResultSet rs, int position, SharedSessionContractImplementor session, Object owner)
            throws SQLException {
        return rs.getObject(position, LocalTime.class);
    }

    @Override
    public void nullSafeSet(PreparedStatement st, LocalTime value, int index, SharedSessionContractImplementor session)
            throws SQLException {
        if (value == null) {
            st.setNull(index, Types.TIME);
        } else {
            st.setObject(index, value);
        }
    }

    @Override
    public LocalTime deepCopy(LocalTime value) {
        return value;
    }

    @Override
    public boolean isMutable() {
        return false;
    }

    @Override
    public Serializable disassemble(LocalTime value) {
        return value;
    }

    @Override
    public LocalTime assemble(Serializable cached, Object owner) {
        return (LocalTime) cached;
    }

    @Override
    public LocalTime replace(LocalTime detached, LocalTime managed, Object owner) {
        return detached;
    }
}
