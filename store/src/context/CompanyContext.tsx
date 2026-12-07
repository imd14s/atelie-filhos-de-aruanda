/* eslint-disable react-refresh/only-export-components */
import React, { createContext, useContext, useEffect, useState, ReactNode } from 'react';
import { DEFAULT_COMPANY } from '../config/company';
import { companyService } from '../services/companyService';
import type { PublicCompany } from '../types/company';

const CompanyContext = createContext<PublicCompany>(DEFAULT_COMPANY);

/**
 * Carrega uma vez por sessão os dados públicos da empresa (nome, contato,
 * CNPJ, redes) e os entrega à loja. Enquanto carrega, usa os padrões, então a
 * página nunca fica sem rodapé ou contato.
 *
 * @param props filhos
 * @returns provedor
 */
export const CompanyProvider: React.FC<{ children: ReactNode }> = ({ children }) => {
  const [company, setCompany] = useState<PublicCompany>(DEFAULT_COMPANY);

  useEffect(() => {
    let cancelled = false;
    companyService.getPublicCompany().then((loaded) => {
      if (!cancelled) setCompany(loaded);
    });
    return () => {
      cancelled = true;
    };
  }, []);

  return <CompanyContext.Provider value={company}>{children}</CompanyContext.Provider>;
};

/**
 * Dados públicos da empresa. Fora do provedor (ex.: testes isolados) devolve os padrões.
 *
 * @returns dados da empresa
 */
export const useCompany = (): PublicCompany => useContext(CompanyContext);
