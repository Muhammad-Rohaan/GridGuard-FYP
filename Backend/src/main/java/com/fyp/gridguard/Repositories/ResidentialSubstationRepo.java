package com.fyp.gridguard.Repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.fyp.gridguard.Models.ResidentialSubstation;

@Repository 
public interface ResidentialSubstationRepo extends JpaRepository<ResidentialSubstation, Long>{
    
    

}
