import { useEffect, useState, useCallback } from 'react';
import { AuditService } from '../../services/AuditService';
import type { AuditLog } from '../../types/audit';

export function AuditLogPage() {
  const [logs, setLogs] = useState<AuditLog[]>([]);
  const [loading, setLoading] = useState(true);
  const [filterAction, setFilterAction] = useState('');
  const [filterResource, setFilterResource] = useState('');
  const [filterPerformedBy, setFilterPerformedBy] = useState('');
  const [startDate, setStartDate] = useState('');
  const [endDate, setEndDate] = useState('');

  const loadLogs = useCallback(async () => {
    setLoading(true);
    try {
      const data = await AuditService.getAll({
        action: filterAction || undefined,
        resource: filterResource || undefined,
        performedBy: filterPerformedBy || undefined,
        startDate: startDate || undefined,
        endDate: endDate || undefined
      });
      setLogs(data);
    } catch (error) {
      console.error('Erro ao carregar logs', error);
    } finally {
      setLoading(false);
    }
  }, [filterAction, filterResource, filterPerformedBy, startDate, endDate]);

    useEffect(() => {
        loadLogs();
    }, [loadLogs]);

    return (
        <div className="space-y-6">
<div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
  <div>
    <h1 data-testid="audit-title" className="text-2xl font-bold text-gray-800">Auditoria</h1>
    <p className="text-gray-500">Histórico de ações e segurança (Retenção 90 dias)</p>
  </div>
  <div className="flex flex-wrap items-center gap-2 sm:gap-4">
    <div className="flex flex-wrap items-center gap-2">
      <label className="text-xs font-bold text-gray-500 uppercase">Período:</label>
<input
  type="date"
  name="startDate"
  data-testid="audit-startDate"
  value={startDate}
      onChange={(event) => setStartDate(event.target.value)}
  className="w-full p-2 border rounded-lg bg-white text-sm outline-none focus:ring-2 focus:ring-indigo-500 sm:w-auto"
/>
      <span className="text-gray-400">até</span>
<input
  type="date"
  name="endDate"
  data-testid="audit-endDate"
  value={endDate}
      onChange={(event) => setEndDate(event.target.value)}
  className="w-full p-2 border rounded-lg bg-white text-sm outline-none focus:ring-2 focus:ring-indigo-500 sm:w-auto"
/>
    </div>
<select
  name="action"
  data-testid="audit-action"
  value={filterAction}
      onChange={(event) => setFilterAction(event.target.value)}
  className="w-full p-2 border rounded-lg bg-white text-sm outline-none focus:ring-2 focus:ring-indigo-500 sm:w-auto"
>
      <option value="">Todas as Ações</option>
      <option value="CREATE">Criar</option>
      <option value="UPDATE">Atualizar</option>
      <option value="DELETE">Deletar</option>
      <option value="LOGIN">Login</option>
    </select>
    <input
      type="text"
      name="resource"
      data-testid="audit-resource"
      placeholder="Recurso"
      value={filterResource}
      onChange={(event) => setFilterResource(event.target.value)}
      className="w-full p-2 border rounded-lg bg-white text-sm outline-none focus:ring-2 focus:ring-indigo-500 sm:w-auto"
    />
    <input
      type="text"
      name="performedBy"
      data-testid="audit-performedBy"
      placeholder="Usuário"
      value={filterPerformedBy}
      onChange={(event) => setFilterPerformedBy(event.target.value)}
      className="w-full p-2 border rounded-lg bg-white text-sm outline-none focus:ring-2 focus:ring-indigo-500 sm:w-auto"
    />
  </div>
</div>

            <div className="bg-white rounded-xl shadow-sm border border-gray-100 overflow-x-auto">
                {loading ? (
                    <div className="p-8 text-center text-gray-500">Carregando logs...</div>
                ) : (
                    <table className="w-full min-w-[720px] text-left">
                        <thead className="bg-gray-50 border-b">
                            <tr>
                                <th className="p-4 text-sm font-semibold text-gray-600">Ação</th>
                                <th className="p-4 text-sm font-semibold text-gray-600">Recurso</th>
                                <th className="p-4 text-sm font-semibold text-gray-600">Detalhes</th>
                                <th className="p-4 text-sm font-semibold text-gray-600">Autor</th>
                                <th className="p-4 text-sm font-semibold text-gray-600">Data</th>
                            </tr>
                        </thead>
                        <tbody className="divide-y divide-gray-100">
                            {logs.length === 0 ? (
                                <tr>
                                    <td colSpan={5} className="p-8 text-center text-gray-500 italic">
                                        Nenhum registro de auditoria encontrado.
                                    </td>
                                </tr>
                            ) : (
                                logs.map((log) => (
                                    <tr key={log.id} className="hover:bg-gray-50 transition text-sm">
                                        <td className="p-4 font-bold text-gray-700">{log.action}</td>
                                        <td className="p-4 text-gray-600 truncate max-w-xs">{log.resource}</td>
                                        <td className="p-4 text-gray-600">{log.details}</td>
                                        <td className="p-4 text-gray-800">{log.performedBy?.name || 'Sistema'}</td>
                                        <td className="p-4 text-gray-500">
                                            {new Date(log.timestamp).toLocaleString()}
                                        </td>
                                    </tr>
                                ))
                            )}
                        </tbody>
                    </table>
                )}
            </div>
        </div>
    );
}
