package com.ragops.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name="rag_strategies")
public class RagStrategy {
	@Id
	@GeneratedValue(strategy=GenerationType.UUID)
	private UUID id;

	@Column(nullable=false)
	private String name;

	@Column(name="chunk_size", nullable=false)
	private int chunkSize;

	@Column(nullable=false)
	private int overlap;

	@Column(name="k_value", nullable=false)
	private int kValue;
		
	@Column(name="is_winner", nullable=false)
	private boolean isWinner=false;

	@Column(name="created_at", nullable=false, updatable=false)
	private LocalDateTime createdAt =LocalDateTime.now();

	public int getChunkSize() {
		return chunkSize;
	}

	public int getOverlap(){
		return overlap;
	}

	public int getKValue() {
		return kValue;
	}

	public UUID getId() {return id;}

	public String getName() {return name;}

	public boolean isWinner() {
		return isWinner;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setChunkSize(int chunkSize) {this.chunkSize=chunkSize;}
	public void setOverlap(int overlap) {this.overlap= overlap;}
	public void setId(UUID id) {this.id=id;}
	public void setName(String name){this.name=name;}
	public void setKValue(int kValue) {this.kValue = kValue;}
	public void setWinner(boolean winner) {isWinner = winner;}
	
}
	

