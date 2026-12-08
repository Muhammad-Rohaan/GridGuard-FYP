package com.fyp.gridguard.Repositories;

import com.fyp.gridguard.Models.Substation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository 
public interface SubstationRepo extends JpaRepository<Substation, Long>{
    
    

}
