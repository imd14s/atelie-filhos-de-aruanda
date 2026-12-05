import { useState, useEffect } from 'react';
import { Save, User, Bell, Check, X, Search, Mail, Shield } from 'lucide-react';
import { StaffNotificationService } from '../../services/StaffNotificationService';
import type { StaffUser, StaffNotificationConfig } from '../../services/StaffNotificationService';

const SUPPORT_ALERT_TYPES = [
  'PAYMENT_INCONSISTENCY', 'ORDER_PAYMENT_UPDATE_FAILED', 'WEBHOOK_INVALID_SIGNATURE',
  'STOCK_NEGATIVE', 'INVOICE_EMISSION_FAILED', 'EMAIL_DELIVERY_FAILED',
  'DATABASE_OR_STORAGE_UNAVAILABLE', 'SECURITY_BRUTE_FORCE', 'SECURITY_TOKEN_REUSE',
  'ALL_SHIPPING_PROVIDERS_FAILED', 'SHIPPING_LABEL_FAILED', 'SHIPPING_WEBHOOK_FAILED',
  'LOW_STOCK_ALERT', 'SUBSCRIPTION_RENEWAL_FAILED', 'SCHEDULER_FAILURE', 'RATE_LIMIT_ABUSE',
  'METHOD_NOT_ALLOWED_SCAN', 'CROSS_APP_ACCESS_ATTEMPT', 'COUPON_ABUSE', 'MEDIA_NOT_FOUND'
];

const NOTIFICATION_TYPES = [
  { id: 'ORDER_PLACED', label: 'Novo Pedido', description: 'Receber e-mail quando um novo pedido for realizado.' },
  { id: 'ORDER_CANCELLED', label: 'Pedido Cancelado', description: 'Receber e-mail quando um pedido for cancelado.' },
  { id: 'ORDER_PAYMENT_CONFIRMED', label: 'Pagamento Confirmado', description: 'Receber e-mail quando o pagamento de um pedido for confirmado.' },
  { id: 'ORDER_SHIPPED', label: 'Pedido Enviado', description: 'Receber e-mail quando um pedido for enviado/postado.' },
  { id: 'ORDER_OUT_FOR_DELIVERY', label: 'Saiu para Entrega', description: 'Receber e-mail quando um pedido sair para entrega.' },
  { id: 'ORDER_DELIVERED', label: 'Pedido Entregue', description: 'Receber e-mail quando um pedido for entregue.' },
  { id: 'NEW_BLOG_COMMENT', label: 'Novo Comentário', description: 'Receber e-mail quando alguém comentar em um artigo do blog.' },
  { id: 'NEW_PRODUCT_REVIEW', label: 'Nova Avaliação', description: 'Receber e-mail quando um produto receber uma nova avaliação.' },
  { id: 'NEW_CONTACT_MESSAGE', label: 'Nova Mensagem de Contato', description: 'Receber e-mail quando alguém enviar uma mensagem pelo formulário de contato.' },
  { id: 'NOTIFICATION_SUPORT', label: 'Suporte / Alertas de Sistema', description: 'Receber todos os alertas de sistema (pagamento, segurança, estoque, frete, infraestrutura). Habilita os 20 alertas de uma vez.' }
];

export function StaffNotificationsPage() {
  const [users, setUsers] = useState<StaffUser[]>([]);
  const [selectedUser, setSelectedUser] = useState<StaffUser | null>(null);
  const [configs, setConfigs] = useState<Record<string, boolean>>({});
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [searchTerm, setSearchTerm] = useState('');
  const [message, setMessage] = useState<{ text: string, type: 'success' | 'error' } | null>(null);

  useEffect(() => {
    loadUsers();
  }, []);

  const loadUsers = async () => {
    try {
      setLoading(true);
      const data = await StaffNotificationService.getStaffUsers();
      setUsers(data);
    } catch (error) {
      console.error('Erro ao carregar usuários:', error);
      setMessage({ text: 'Erro ao carregar usuários da equipe.', type: 'error' });
    } finally {
      setLoading(false);
    }
  };

  const loadUserConfigs = async (user: StaffUser) => {
    try {
      setLoading(true);
      setSelectedUser(user);
      const data = await StaffNotificationService.getUserConfigs(user.id);
      
      const configMap: Record<string, boolean> = {};
      NOTIFICATION_TYPES.forEach(type => {
        if (type.id === 'NOTIFICATION_SUPORT') {
          const supportConfigs = data.filter(_config => SUPPORT_ALERT_TYPES.includes(_config.eventType));
          configMap[type.id] = supportConfigs.length === SUPPORT_ALERT_TYPES.length && supportConfigs.every(_cfg => _cfg.enabled);
        } else {
          const found = data.find(_config => _config.eventType === type.id);
          configMap[type.id] = found ? found.enabled : false;
        }
      });
      // garantir entrada para cada alerta individual (controlado pelo toggle de suporte)
      SUPPORT_ALERT_TYPES.forEach(typeId => {
        const found = data.find(_config => _config.eventType === typeId);
        configMap[typeId] = found ? found.enabled : false;
      });
      setConfigs(configMap);
      setMessage(null);
    } catch (error) {
      console.error('Erro ao carregar configurações:', error);
      setMessage({ text: 'Erro ao carregar configurações do usuário.', type: 'error' });
    } finally {
      setLoading(false);
    }
  };

  const handleToggle = (typeId: string) => {
    setConfigs(prev => {
      const newValue = !prev[typeId];
      const next = { ...prev, [typeId]: newValue };
      if (typeId === 'NOTIFICATION_SUPORT') {
        SUPPORT_ALERT_TYPES.forEach(typeId => { next[typeId] = newValue; });
      }
      return next;
    });
  };

  const handleSave = async () => {
    if (!selectedUser) return;

    try {
      setSaving(true);
      const payload: StaffNotificationConfig[] = Object.entries(configs)
        .filter(([type]) => type !== 'NOTIFICATION_SUPORT')
        .map(([type, enabled]) => ({
        userId: selectedUser.id,
        eventType: type as StaffNotificationConfig['eventType'],
        enabled
      }));

      await StaffNotificationService.updateConfigs(selectedUser.id, payload);
      setMessage({ text: 'Configurações salvas com sucesso!', type: 'success' });
      setTimeout(() => setMessage(null), 3000);
    } catch (error) {
      console.error('Erro ao salvar configurações:', error);
      setMessage({ text: 'Erro ao salvar configurações.', type: 'error' });
    } finally {
      setSaving(false);
    }
  };

const filteredUsers = users.filter(_userItem => {
  const userName = _userItem.name || '';
  const userEmail = _userItem.email || '';
  const search = searchTerm.toLowerCase();
  return userName.toLowerCase().includes(search) || userEmail.toLowerCase().includes(search);
});

  return (
    <div className="space-y-6 max-w-7xl mx-auto">
      <div className="flex justify-between items-center bg-white p-6 rounded-xl shadow-sm border border-gray-100">
        <div>
          <h1 className="text-2xl font-bold text-gray-900 flex items-center gap-2">
            <Bell className="text-indigo-600" />
            Notificações da Equipe
          </h1>
          <p className="text-gray-500 mt-1 text-sm">
            Gerencie quais alertas de sistema cada membro da equipe deve receber por e-mail.
          </p>
        </div>
      </div>

      <div className="grid grid-cols-1 gap-6 md:grid-cols-3 md:h-[calc(100dvh-250px)]">
        {/* Sidebar de Usuários */}
        <div className="bg-white rounded-xl shadow-sm border border-gray-100 flex flex-col overflow-hidden">
          <div className="p-4 border-b">
            <div className="relative">
              <Search className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-400 w-4 h-4" />
              <input
                type="text"
                placeholder="Buscar usuário..."
                className="w-full pl-10 pr-4 py-2 bg-gray-50 border border-gray-200 rounded-lg text-sm focus:ring-2 focus:ring-indigo-500 outline-none transition-all"
                value={searchTerm}
                onChange={event => setSearchTerm(event.target.value)}
              />
            </div>
          </div>

          <div className="flex-1 overflow-y-auto p-2 space-y-1">
            {loading && users.length === 0 ? (
              <div className="p-4 text-center text-gray-400 text-sm italic">Carregando usuários...</div>
            ) : filteredUsers.length === 0 ? (
              <div className="p-4 text-center text-gray-400 text-sm italic">Nenhum usuário encontrado.</div>
            ) : (
              filteredUsers.map(user => (
                <button
                  key={user.id}
                  onClick={() => loadUserConfigs(user)}
                  className={`w-full text-left p-3 rounded-lg transition-all flex items-center gap-3 ${
                    selectedUser?.id === user.id ? 'bg-indigo-50 border-indigo-100 border text-indigo-700 shadow-sm' : 'hover:bg-gray-50 text-gray-700'
                  }`}
                >
                  <div className={`w-8 h-8 rounded-full flex items-center justify-center font-bold text-xs ${
                    selectedUser?.id === user.id ? 'bg-indigo-600 text-white' : 'bg-gray-100 text-gray-500'
                  }`}>
                    {user.name.charAt(0)}
                  </div>
                  <div className="flex-1 min-w-0">
                    <p className="text-sm font-semibold truncate">{user.name}</p>
                    <p className="text-xs opacity-70 truncate">{user.email}</p>
                  </div>
                </button>
              ))
            )}
          </div>
        </div>

        {/* Painel de Configurações */}
        <div className="md:col-span-2 bg-white rounded-xl shadow-sm border border-gray-100 flex flex-col overflow-hidden">
          {selectedUser ? (
            <>
              <div className="flex flex-col gap-3 border-b bg-gray-50/50 p-6 sm:flex-row sm:items-center sm:justify-between">
                <div className="flex items-center gap-4">
                  <div className="w-12 h-12 bg-indigo-100 rounded-full flex items-center justify-center text-indigo-600">
                    <User size={24} />
                  </div>
                  <div>
                    <h2 className="text-lg font-bold text-gray-900">{selectedUser.name}</h2>
                    <div className="flex flex-wrap items-center gap-2 text-sm text-gray-500">
                      <span className="inline-flex items-center gap-1"><Mail size={14} /> {selectedUser.email}</span>
                      <span className="hidden sm:inline">•</span>
                      <span className="inline-flex items-center gap-1"><Shield size={14} /> {selectedUser.role}</span>
                    </div>
                  </div>
                </div>
                <button
                  onClick={handleSave}
                  disabled={saving || loading}
                  className="flex w-full items-center justify-center gap-2 rounded-lg bg-indigo-600 px-6 py-2 font-medium text-white transition hover:bg-indigo-700 disabled:opacity-50 sm:w-auto"
                >
                  {saving ? <div className="w-4 h-4 border-2 border-white/20 border-t-white rounded-full animate-spin" /> : <Save size={18} />}
                  Salvar
                </button>
              </div>

              <div className="flex-1 overflow-y-auto p-6 space-y-6">
                {message && (
                  <div className={`p-4 rounded-lg flex items-center gap-3 transition-all ${
                    message.type === 'success' ? 'bg-green-50 text-green-700 border border-green-100' : 'bg-red-50 text-red-700 border border-red-100'
                  }`}>
                    {message.type === 'success' ? <Check size={18} /> : <X size={18} />}
                    <span className="text-sm font-medium">{message.text}</span>
                  </div>
                )}

                <div className="space-y-4">
                  <h3 className="text-sm font-bold text-gray-400 uppercase tracking-wider">Gatilhos de Notificação</h3>
                  <div className="grid grid-cols-1 gap-4">
                    {NOTIFICATION_TYPES.map(type => (
                      <div 
                        key={type.id} 
                        className={`p-4 rounded-xl border transition-all flex items-center justify-between cursor-pointer ${
                          configs[type.id] ? 'bg-white border-indigo-200 shadow-sm' : 'bg-gray-50/50 border-gray-100 opacity-60'
                        }`}
                        onClick={() => handleToggle(type.id)}
                      >
                        <div className="space-y-1">
                          <p className={`font-bold text-sm ${configs[type.id] ? 'text-indigo-900' : 'text-gray-600'}`}>{type.label}</p>
                          <p className="text-xs text-gray-500 leading-relaxed max-w-md">{type.description}</p>
                        </div>
                        <div className={`w-12 h-6 rounded-full transition-all relative ${configs[type.id] ? 'bg-indigo-600' : 'bg-gray-300'}`}>
                          <div className={`absolute top-1 bg-white w-4 h-4 rounded-full transition-all shadow-sm ${configs[type.id] ? 'right-1' : 'left-1'}`} />
                        </div>
                      </div>
                    ))}
                  </div>
                </div>

                <div className="p-4 bg-blue-50 rounded-xl border border-blue-100 flex gap-3">
                  <div className="bg-blue-100 p-2 rounded-lg h-fit text-blue-600">
                    <Shield size={16} />
                  </div>
                  <div className="text-xs text-blue-700 leading-relaxed">
                    <strong>Importante:</strong> As notificações enviadas para a equipe são estritamente informativas e não contêm links de acesso direto. Certifique-se de que o e-mail do usuário está atualizado.
                  </div>
                </div>
              </div>
            </>
          ) : (
            <div className="flex-1 flex flex-col items-center justify-center text-gray-400 p-12 text-center space-y-4">
              <div className="w-20 h-20 bg-gray-50 rounded-full flex items-center justify-center">
                <User size={40} className="opacity-20" />
              </div>
              <div>
                <p className="font-bold text-gray-600">Selecione um membro da equipe</p>
                <p className="text-sm mt-1">Selecione um usuário na lista ao lado para configurar as permissões de notificação.</p>
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
