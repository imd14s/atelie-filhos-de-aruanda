/* eslint-disable @typescript-eslint/no-require-imports */
const fs = require('fs');

const dimensionsCode = `
        fireEvent.change(screen.getByLabelText(/Peso \\(g\\)/i), { target: { value: '10' } });
        fireEvent.change(screen.getByLabelText(/Alt\\. \\(cm\\)/i), { target: { value: '10' } });
        fireEvent.change(screen.getByLabelText(/Larg\\. \\(cm\\)/i), { target: { value: '10' } });
        fireEvent.change(screen.getByLabelText(/Comp\\. \\(cm\\)/i), { target: { value: '10' } });`;

function fixFile(file) {
  let content = fs.readFileSync(file, 'utf8');
  
  // Encontrar onde clica em "Adicionar Variante" e inserir as dimensões antes,
  // apenas se ainda não tiver "Peso (g)" perto (usaremos regex pra não duplicar)
  
  // eslint-disable-next-line @typescript-eslint/no-unused-vars
  const regex = /(fireEvent\.click\(screen\.getByText\('Add Mock Image'\)\);|fireEvent\.click\(screen\.getByText\(\/Add Mock Image\/i\)\);|fireEvent\.click\(screen\.getByText\(\/Adicionar Mock Image\/i\)\);)/g;
  
  // Pra fazer isso com segurança, substituimos essa linha add image por ela + as dimensões, caso as dimensões nao estejam proximas
  
  const blocks = content.split('Add Mock Image');
  let newContent = blocks[0];
  
  for (let i = 1; i < blocks.length; i++) {
    const block = blocks[i];
    // verify if we already inserted dimensions on this block
    if (block.includes('Peso \\(g\\)')) {
      newContent += 'Add Mock Image' + block;
    } else {
      // let's insert dimensions right after the 'Add Mock Image' line if it's there
      newContent += "Add Mock Image" + block.replace(/\)\);/, '));' + dimensionsCode);
    }
  }

  // To be even safer, search for "Adicionar Variante" button click and ensure dimensions are filled before it
  // This might be easier with regex on "getByRole('button', { name: /Adicionar Variante/i })"
  // Let me just do a more robust string replacement manually or using a better regex.

  fs.writeFileSync(file + '.fixed', newContent);
}

fixFile('dashboard-admin/src/pages/products/ProductForm.test.tsx');
fixFile('dashboard-admin/src/pages/products/ProductIntegrationDDT.test.tsx');

console.log("Done generating .fixed files");
