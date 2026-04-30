
import CreatableSelect from 'react-select/creatable';
import type { Category } from '../../types/category';

interface CreatableCategorySelectProps {
  categories: Category[];
  value: string;
  onChange: (_value: string, _newCategoryName?: string) => void;
  error?: string;
  testId?: string;
}

export function CreatableCategorySelect({ categories, value, onChange, error, testId }: CreatableCategorySelectProps) {
  // Map our categories to react-select options format
  const categoryOptions = categories.map((_category) => ({
    value: _category.id,
    label: _category.name
  }));

  // Find the selected option - use null for no selection to show placeholder
  const valueStr = value || '';
  let selectedOption;
  
  if (valueStr && valueStr.length > 0) {
    // Has value - find matching category
    selectedOption = categoryOptions.find((_option) => String(_option.value) === valueStr) || null;
  } else {
    // No value - set to null to show placeholder
    selectedOption = null;
  }

    const handleChange = (newValue: unknown) => {
        if (!newValue) {
            onChange('');
            return;
        }

        const _value = newValue as { value: string; label: string; __isNew__?: boolean };
        if (_value.__isNew__) {
            // The user created a new category (transient)
            onChange(`NEW_${_value.label}`, _value.label);
        } else {
            // The user selected an existing category
            onChange(_value.value);
        }
    };

    // Rule: Only allow creating a new category if the typed name has at least 3 characters
    // and it doesn't already exist in the options list
    const isValidNewOption = (inputValue: string, _selectValue: unknown, selectOptions: readonly unknown[]) => {
        if (inputValue.trim().length < 3) return false;
        const exactMatch = selectOptions.some(
            (_option) => {
                const label = (_option as { label?: string }).label;
                return label?.toLowerCase() === inputValue.trim().toLowerCase();
            }
        );
        return !exactMatch;
    };

return (
    <div className="w-full">
      <CreatableSelect
  inputId="category"
  isClearable
  options={categoryOptions}
  value={value && value.length > 0 ? selectedOption : undefined}
  onChange={handleChange as (newValue: unknown) => void}
  isValidNewOption={isValidNewOption}
  formatCreateLabel={(inputValue) => `Adicionar "${inputValue}"`}
  placeholder="Selecione ou digite para adicionar uma categoria..."
                noOptionsMessage={({ inputValue }) =>
                    inputValue.length < 3
                        ? "Digite 3 ou mais letras para ver opções ou criar"
                        : "Nenhuma categoria existente encontrada."
                }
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
