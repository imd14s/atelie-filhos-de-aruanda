package com.atelie.ecommerce.infrastructure.persistence.finance;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.finance.gateway.ExpenseGateway;
import com.atelie.ecommerce.domain.finance.model.Expense;
import com.atelie.ecommerce.infrastructure.persistence.finance.entity.ExpenseEntity;
import com.atelie.ecommerce.infrastructure.persistence.finance.entity.SalesOriginEntity;

/**
 * Adaptador JPA das despesas operacionais.
 */
@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ExpensePersistenceAdapter implements ExpenseGateway {

	private final JpaExpenseRepository repository;
	private final JpaSalesOriginRepository originRepository;

	@Override
	public Page<Expense> search(LocalDate startDate, LocalDate endDate, UUID originId, String query,
			Pageable pageable) {
		return repository.findAll(ExpenseSpecification.withFilters(startDate, endDate, originId, query), pageable)
				.map(this::toDomain);
	}

	@Override
	public Optional<Expense> findById(UUID id) {
		return repository.findById(id).map(this::toDomain);
	}

	@Override
	public List<Expense> findByDateBetween(LocalDate startDate, LocalDate endDate) {
		return repository.findByExpenseDateBetweenOrderByExpenseDateAsc(startDate, endDate).stream().map(this::toDomain)
				.toList();
	}

	@Override
	@Transactional
	public Expense save(Expense expense) {
		ExpenseEntity entity = expense.id() == null ? new ExpenseEntity()
				: repository.findById(expense.id())
						.orElseThrow(() -> new NotFoundException("Despesa não encontrada"));

		SalesOriginEntity origin = originRepository.findById(expense.originId())
				.orElseThrow(() -> new NotFoundException("Origem da despesa não encontrada"));

		entity.setExpenseDate(expense.expenseDate());
		entity.setReason(expense.reason());
		entity.setOrigin(origin);
		entity.setAmount(expense.amount());
		entity.setNotes(expense.notes());
		if (entity.getCreatedBy() == null) {
			entity.setCreatedBy(expense.createdBy());
		}
		return toDomain(repository.save(entity));
	}

	@Override
	@Transactional
	public void deleteById(UUID id) {
		repository.deleteById(id);
	}

	@Override
	public boolean existsByOriginId(UUID originId) {
		return repository.existsByOriginId(originId);
	}

	/**
	 * Converte a entidade JPA para o modelo de domínio.
	 *
	 * @param entity entidade persistida
	 * @return despesa de domínio
	 */
	private Expense toDomain(ExpenseEntity entity) {
		SalesOriginEntity origin = entity.getOrigin();
		return new Expense(entity.getExpenseId(), entity.getExpenseDate(), entity.getReason(), origin.getOriginId(),
				origin.getName(), entity.getAmount(), entity.getNotes(), entity.getCreatedBy(),
				entity.getCreatedAt());
	}
}
