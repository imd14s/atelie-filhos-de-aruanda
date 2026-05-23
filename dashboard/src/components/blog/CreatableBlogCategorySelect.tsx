/**
 * CreatableBlogCategorySelect - Creatable select component for blog categories.
 * Follows the same pattern as CreatableCategorySelect used in ProductForm.
 * Allows the user to search, filter, and create new blog categories inline.
 *
 * Props:
 *   categories: BlogCategory[] - The list of available blog categories.
 *   value: string - The currently selected category ID.
 *   onChange: (value: string, newCategoryTitle?: string) => void - Called when selection changes.
 *   error?: string - Optional error message to display below the select.
 */

import CreatableSelect from 'react-select/creatable';
import type { BlogCategory } from '../../services/api/blog.service';

interface CreatableBlogCategorySelectProps {
  categories: BlogCategory[];
  value: string;
  onChange: (_value: string, _newCategoryTitle?: string) => void;
  error?: string;
}

export function CreatableBlogCategorySelect({ categories, value, onChange, error }: CreatableBlogCategorySelectProps) {
    /**
     * Maps blog categories into react-select options format.
     * Subcategories (those with parentId) are prefixed with "—" for visual hierarchy.
     */
    const options = categories.map((category) => ({
        value: category.id,
        label: category.parentId ? `— ${category.title}` : category.title,
        isNew: false
    }));

    /**
     * Resolves the currently selected option.
     * If the value starts with "NEW_", it represents a dynamically created category
     * that hasn't been persisted yet.
     */
    const selectedOption = value?.startsWith('NEW_')
        ? { value, label: value.replace('NEW_', ''), isNew: true }
        : options.find((option) => option.value === value) || null;

    /**
     * Handles option changes from the CreatableSelect.
     * If the user creates a new category, it passes a transient "NEW_" prefixed ID.
     * If the user selects an existing one, it passes the real ID.
     */
    const handleChange = (newValue: unknown) => {
        if (!newValue) {
            onChange('');
            return;
        }

        const newValueParsed = newValue as { value: string; label: string; __isNew__?: boolean };
        if (newValueParsed.__isNew__) {
            onChange(`NEW_${newValueParsed.label}`, newValueParsed.label);
        } else {
            onChange(newValueParsed.value);
        }
    };

    /**
     * Validates whether a new option can be created.
     * Requires at least 3 characters and must not match an existing category name.
     */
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
            <CreatableSelect
                inputId="blogCategory"
                isClearable
                options={options}
                value={selectedOption}
                onChange={handleChange as (_newValue: unknown) => void}
                isValidNewOption={isValidNewOption}
                formatCreateLabel={(inputValue) => `Adicionar "${inputValue}"`}
                placeholder="Selecione ou digite para criar..."
                noOptionsMessage={({ inputValue }) =>
                    inputValue.length < 3
                        ? "Digite 3 ou mais letras para ver opções ou criar"
                        : "Nenhuma categoria encontrada."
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
                        cursor: 'pointer',
                        fontSize: '0.875rem',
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
                        fontSize: '0.875rem',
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
