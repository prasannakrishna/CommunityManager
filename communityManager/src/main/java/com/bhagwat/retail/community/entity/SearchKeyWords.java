package com.bhagwat.retail.community.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "search_keywords")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SearchKeyWords {
    @Id
    @Column(name = "search_key", length = 17, unique = true, nullable = false)
    private String searchKey;
}
