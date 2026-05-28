import { useState, useMemo } from 'react';
import CreatableSelect from 'react-select/creatable';
import type { Category } from '../../types/category';

interface CategoryOption {
  value: string;
  label: string;
  isNew: boolean;
}

interface CreatableCategorySelectProps {
  categories: Category[];
  value: string;
  onChange: (_value: string, _newCategoryName?: string) => void;
  onCreateCategory?: (_name: string) => Promise<string>;
  error?: string;
  testId?: string;
  isLoading?: boolean;
}

export function CreatableCategorySelect({ categories, value, onChange, onCreateCategory, error, testId, isLoading = false }: CreatableCategorySelectProps) {
  const [extraOptions, setExtraOptions] = useState<CategoryOption[]>([]);

  const baseOptions = useMemo(() => categories.map((category) => ({
    value: category.id,
    label: category.name,
    isNew: false,
  })), [categories]);

  const localOptions = useMemo(() => [...baseOptions, ...extraOptions], [baseOptions, extraOptions]);

  const selectedOption = useMemo(() => {
    if (!value || value.trim().length === 0) return null;
    if (value.startsWith('NEW_')) {
      return { value, label: value.replace('NEW_', ''), isNew: true };
    }
    return localOptions.find((option) => option.value === value) || null;
  }, [value, localOptions]);

  const handleChange = (newValue: unknown) => {
    if (!newValue) {
      onChange('');
      return;
    }

  const selectedValue = newValue as { value: string; label: string; __isNew__?: boolean };
  if (selectedValue.__isNew__) {
    onChange(`NEW_${selectedValue.label}`, selectedValue.label);
  } else {
    onChange(selectedValue.value);
  }
  };

  const handleCreateOption = async (inputValue: string) => {
    if (!onCreateCategory) return;

    const tempValue = `NEW_${inputValue}`;
    const tempOption: CategoryOption = { value: tempValue, label: inputValue, isNew: true };
    setExtraOptions((prev) => [...prev, tempOption]);
    onChange(tempValue, inputValue);

    try {
      const categoryId = await onCreateCategory(inputValue);
      setExtraOptions((prev) => {
    const withoutTemp = prev.filter((option) => option.value !== tempValue);
    if (!baseOptions.some((option) => option.value === categoryId) && !withoutTemp.some((option) => option.value === categoryId)) {
          withoutTemp.push({ value: categoryId, label: inputValue, isNew: false });
        }
        return withoutTemp;
      });
      onChange(categoryId);
    } catch {
      setExtraOptions((prev) => prev.filter((option) => option.value !== tempValue));
      onChange('');
    }
  };

  const isValidNewOption = (inputValue: string, _selectValue: unknown, selectOptions: readonly unknown[]) => {
    if (inputValue.trim().length < 3) return false;
    const exactMatch = selectOptions.some(
    (option) => {
    const label = (option as { label?: string }).label;
        return label?.toLowerCase() === inputValue.trim().toLowerCase();
      }
    );
    return !exactMatch;
  };

  return (
    <div className="w-full">
      <input
        type="text"
        style={{ opacity: 0, position: 'absolute', pointerEvents: 'none' }}
        data-testid={testId}
        value={value || ''}
  onChange={(event) => {
    onChange(event.target.value);
  }}
      />
      <CreatableSelect
        inputId="product-category-select"
        isClearable
        options={localOptions}
        value={selectedOption}
        onChange={handleChange as (newValue: unknown) => void}
        onCreateOption={onCreateCategory ? handleCreateOption : undefined}
        isValidNewOption={isValidNewOption}
        formatCreateLabel={(inputValue) => `Adicionar "${inputValue}"`}
        placeholder="Selecione ou digite para adicionar uma categoria..."
        noOptionsMessage={({ inputValue }) =>
          inputValue.length < 3
            ? "Digite 3 ou mais letras para ver opções ou criar"
            : "Nenhuma categoria existente encontrada."
        }
        isLoading={isLoading}
        styles={{
          control: (base, state) => ({
            ...base,
            borderColor: error ? '#ef4444' : state.isFocused ? '#6366f1' : '#e5e7eb',
            boxShadow: state.isFocused ? (error ? '0 0 0 1px #ef4444' : '0 0 0 1px #6366f1') : 'none',
            '&:hover': {
              borderColor: error ? '#ef4444' : state.isFocused ? '#6366f1' : '#d1d5db',
            },
            borderRadius: '0.5rem',
            backgroundColor: 'white',
            cursor: 'pointer'
          }),
          menu: (base) => ({
            ...base,
            backgroundColor: 'white',
            zIndex: 50,
            borderRadius: '0.5rem',
            boxShadow: '0 10px 15px -3px rgba(0, 0, 0, 0.1), 0 4px 6px -2px rgba(0, 0, 0, 0.05)',
            border: '1px solid #e5e7eb',
            overflow: 'hidden'
          }),
          option: (base, state) => ({
            ...base,
            cursor: 'pointer',
            backgroundColor: state.isFocused ? '#f3f4f6' : 'transparent',
            color: state.isFocused ? '#111827' : '#374151',
            '&:active': {
              backgroundColor: '#e5e7eb'
            }
          })
        }}
      />
      {error && <p className="text-red-500 text-xs mt-1">{error}</p>}
    </div>
  );
}
