with open('ProductForm.test.tsx', 'r') as f:
    lines = f.readlines()

new_lines = []
in_empty_submit_test = False
skip_it = False

for line in lines:
    if "it('should show validation errors for empty fields on submit'" in line:
        in_empty_submit_test = True
        new_lines.append(line)
        new_lines.append("        renderWithRouter(['/products/create']);\n")
        new_lines.append("        \n")
        new_lines.append("        // 1. Variant validation\n")
        new_lines.append("        fireEvent.click(screen.getByTestId('save-variant-btn'));\n")
        new_lines.append("        await waitFor(() => {\n")
        new_lines.append("            expect(mockAddToast).toHaveBeenCalledWith(expect.stringMatching(/O título é obrigatório para a primeira variante/i), 'error');\n")
        new_lines.append("        });\n")
        new_lines.append("        \n")
        new_lines.append("        // 2. Main product validation\n")
        new_lines.append("        fireEvent.click(screen.getByText(/Salvar Produto/i));\n")
        new_lines.append("        await waitFor(() => {\n")
        new_lines.append("            expect(mockAddToast).toHaveBeenCalledWith(expect.stringMatching(/Categoria é obrigatória/i), 'error');\n")
        new_lines.append("        });\n")
        new_lines.append("    });\n")
        skip_it = True
        continue
        
    if in_empty_submit_test:
        if "    });" in line:
            in_empty_submit_test = False
            skip_it = False
        continue
        
    if not skip_it:
        new_lines.append(line)

with open('ProductForm.test.tsx', 'w') as f:
    f.writelines(new_lines)
