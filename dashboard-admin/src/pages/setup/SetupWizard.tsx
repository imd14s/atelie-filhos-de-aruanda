import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { ChevronRight, Check, Store, MapPin, CheckCircle } from 'lucide-react';
import { TenantService, type TenantSetupRequest } from '../../services/TenantService';
import { validateStep1, validateStep2 } from '../../utils/validation';

export function SetupWizard() {
  const navigate = useNavigate();
  const [step, setStep] = useState(1);
  const [loading, setLoading] = useState(false);
  const [errors, setErrors] = useState<{ name?: string; description?: string; address?: string; city?: string; phone?: string }>({});
  const [touched, setTouched] = useState<Record<string, boolean>>({});
  const [formData, setFormData] = useState<TenantSetupRequest>({
    name: '',
    description: '',
    address: '',
    city: '',
    phone: ''
  });

  const handleNext = () => {
    if (step === 1) {
      setTouched({ name: true, description: true });
      const stepErrors = validateStep1(formData.name, formData.description || '');
      setErrors(stepErrors);
      if (Object.keys(stepErrors).length === 0) {
        setStep(_service => s + 1);
      }
    } else if (step === 2) {
      setTouched({ address: true, city: true, phone: true });
      const stepErrors = validateStep2(formData.address || '', formData.city || '', formData.phone || '');
      setErrors(prev => ({ ...prev, ...stepErrors }));
      if (Object.keys(stepErrors).length === 0) {
        setStep(_service => s + 1);
      }
    }
  };
    const handleBack = () => setStep(_service => s - 1);

    const handleSubmit = async () => {
        setLoading(true);
        try {
            await TenantService.saveSetup(formData);
            setTimeout(() => {
                navigate('/');
            }, 1500);
        } catch (error) {
            console.error('Error saving setup:', error);
            setLoading(false);
        }
    };

    return (
        <div className="min-h-screen bg-gray-50 flex flex-col items-center justify-center p-4">

            {/* Steps Indicator */}
            <div className="w-full max-w-2xl mb-8 flex justify-between items-center relative">
                <div className="absolute top-1/2 left-0 w-full h-1 bg-gray-200 -z-10 rounded"></div>
                <div className={`absolute top-1/2 left-0 h-1 bg-indigo-600 -z-10 rounded transition-all duration-500`} style={{ width: `${((step - 1) / 2) * 100}%` }}></div>

                {[1, 2, 3].map(_index => (
                    <div key={i} className={`w-10 h-10 rounded-full flex items-center justify-center border-4 border-gray-50 font-bold transition-colors ${step >= i ? 'bg-indigo-600 text-white' : 'bg-gray-300 text-gray-500'}`}>
                        {step > i ? <Check size={20} /> : i}
                    </div>
                ))}
            </div>

            <div className="bg-white p-8 rounded-2xl shadow-xl w-full max-w-2xl min-h-[400px] flex flex-col">

                {/* Step 1: Dados da Loja */}
                {step === 1 && (
                    <div className="flex-1 space-y-4">
                        <div className="text-center mb-6">
                            <div className="w-16 h-16 bg-indigo-100 text-indigo-600 rounded-full flex items-center justify-center mx-auto mb-4">
                                <Store size={32} />
                            </div>
                            <h2 className="text-2xl font-bold text-gray-800">Vamos configurar sua loja</h2>
                            <p className="text-gray-500">Comece informando os dados básicos</p>
                        </div>

<div>
      <label className="block text-sm font-medium text-gray-700">Nome da Loja</label>
      <input
        className={`w-full p-3 border rounded-lg mt-1 ${touched.name && errors.name ? 'border-red-500 focus:ring-red-500' : 'border-gray-300 focus:ring-indigo-500'} focus:ring-2 focus:outline-none`}
        placeholder="Ex: Minha Loja Incrível"
        value={formData.name}
        onChange={_event => {
          setFormData({ ...formData, name: e.target.value });
          const result = validateStep1(e.target.value, formData.description || '');
          if (result.name) {
            setErrors(prev => ({ ...prev, name: result.name }));
            setTouched(prev => ({ ...prev, name: true }));
          } else if (errors.name) {
            setErrors(prev => ({ ...prev, name: undefined }));
          }
        }}
        onBlur={() => {
          setTouched(prev => ({ ...prev, name: true }));
          const result = validateStep1(formData.name, formData.description || '');
          if (result.name) {
            setErrors(prev => ({ ...prev, name: result.name }));
          }
        }}
      />
      {touched.name && errors.name && (
        <p className="text-red-500 text-sm mt-1">{errors.name}</p>
      )}
    </div>
    <div>
      <label className="block text-sm font-medium text-gray-700">Descrição Curta</label>
      <textarea
        className={`w-full p-3 border rounded-lg mt-1 ${touched.description && errors.description ? 'border-red-500 focus:ring-red-500' : 'border-gray-300 focus:ring-indigo-500'} focus:ring-2 focus:outline-none`}
        placeholder="O que você vende?"
        value={formData.description}
        onChange={_event => {
          setFormData({ ...formData, description: e.target.value });
          const result = validateStep1(formData.name, e.target.value);
          if (result.description) {
            setErrors(prev => ({ ...prev, description: result.description }));
            setTouched(prev => ({ ...prev, description: true }));
          } else if (errors.description) {
            setErrors(prev => ({ ...prev, description: undefined }));
          }
        }}
        onBlur={() => {
          setTouched(prev => ({ ...prev, description: true }));
          const result = validateStep1(formData.name, formData.description || '');
          if (result.description) {
            setErrors(prev => ({ ...prev, description: result.description }));
          }
        }}
      />
      {touched.description && errors.description && (
        <p className="text-red-500 text-sm mt-1">{errors.description}</p>
      )}
    </div>
                    </div>
                )}

                {/* Step 2: Endereço */}
                {step === 2 && (
                    <div className="flex-1 space-y-4">
                        <div className="text-center mb-6">
                            <div className="w-16 h-16 bg-blue-100 text-blue-600 rounded-full flex items-center justify-center mx-auto mb-4">
                                <MapPin size={32} />
                            </div>
                            <h2 className="text-2xl font-bold text-gray-800">Onde você está localizado?</h2>
                            <p className="text-gray-500">Isso ajuda no cálculo do frete</p>
                        </div>

<div className="grid grid-cols-2 gap-4">
    <div className="col-span-2">
      <label className="block text-sm font-medium text-gray-700">Endereço Completo</label>
      <input
        className={`w-full p-3 border rounded-lg mt-1 ${touched.address && errors.address ? 'border-red-500 focus:ring-red-500' : 'border-gray-300 focus:ring-indigo-500'} focus:ring-2 focus:outline-none`}
        placeholder="Rua das Flores, 123"
        value={formData.address}
        onChange={_event => {
          setFormData({ ...formData, address: e.target.value });
          if (errors.address) {
            setErrors(prev => ({ ...prev, address: undefined }));
          }
        }}
onBlur={() => {
              setTouched(prev => ({ ...prev, address: true }));
              const result = validateStep2(formData.address || '', formData.city || '', formData.phone || '');
              if (result.address) {
                setErrors(prev => ({ ...prev, address: result.address }));
              }
            }}
      />
      {touched.address && errors.address && (
        <p className="text-red-500 text-sm mt-1">{errors.address}</p>
      )}
    </div>
    <div>
      <label className="block text-sm font-medium text-gray-700">Cidade</label>
      <input
        className={`w-full p-3 border rounded-lg mt-1 ${touched.city && errors.city ? 'border-red-500 focus:ring-red-500' : 'border-gray-300 focus:ring-indigo-500'} focus:ring-2 focus:outline-none`}
        placeholder="São Paulo"
        value={formData.city}
        onChange={_event => {
          setFormData({ ...formData, city: e.target.value });
          if (errors.city) {
            setErrors(prev => ({ ...prev, city: undefined }));
          }
        }}
onBlur={() => {
              setTouched(prev => ({ ...prev, city: true }));
              const result = validateStep2(formData.address || '', formData.city || '', formData.phone || '');
              if (result.city) {
                setErrors(prev => ({ ...prev, city: result.city }));
              }
            }}
      />
      {touched.city && errors.city && (
        <p className="text-red-500 text-sm mt-1">{errors.city}</p>
      )}
    </div>
    <div>
      <label className="block text-sm font-medium text-gray-700">Telefone / WhatsApp</label>
      <input
        className={`w-full p-3 border rounded-lg mt-1 ${touched.phone && errors.phone ? 'border-red-500 focus:ring-red-500' : 'border-gray-300 focus:ring-indigo-500'} focus:ring-2 focus:outline-none`}
        placeholder="(11) 99999-9999"
        value={formData.phone}
        onChange={_event => {
          setFormData({ ...formData, phone: e.target.value });
          if (errors.phone) {
            setErrors(prev => ({ ...prev, phone: undefined }));
          }
        }}
onBlur={() => {
              setTouched(prev => ({ ...prev, phone: true }));
              const result = validateStep2(formData.address || '', formData.city || '', formData.phone || '');
              if (result.phone) {
                setErrors(prev => ({ ...prev, phone: result.phone }));
              }
            }}
      />
      {touched.phone && errors.phone && (
        <p className="text-red-500 text-sm mt-1">{errors.phone}</p>
      )}
    </div>
  </div>
                    </div>
                )}

                {/* Step 3: Conclusão */}
                {step === 3 && (
                    <div className="flex-1 flex flex-col items-center justify-center text-center space-y-4">
                        <div className="w-20 h-20 bg-green-100 text-green-600 rounded-full flex items-center justify-center mb-4 animate-bounce">
                            <CheckCircle size={40} />
                        </div>
                        <h2 className="text-2xl font-bold text-gray-800">Tudo Pronto!</h2>
                        <p className="text-gray-500 max-w-sm">
                            Sua loja <strong>{formData.name}</strong> foi configurada com sucesso. Você já pode cadastrar produtos e começar a vender.
                        </p>
                    </div>
                )}

                {/* Footer Actions */}
                <div className="flex justify-between mt-8 pt-6 border-t">
                    {step > 1 && step < 3 ? (
                        <button onClick={handleBack} className="px-6 py-2 text-gray-600 hover:bg-gray-100 rounded-lg">
                            Voltar
                        </button>
                    ) : <div></div>}

{step < 3 ? (
      <button
        onClick={handleNext}
        disabled={step === 1 ? !formData.name || !!errors.name || !!errors.description : !formData.city || !!errors.city}
        className="bg-indigo-600 text-white px-8 py-2 rounded-lg flex items-center gap-2 hover:bg-indigo-700 disabled:opacity-50 disabled:cursor-not-allowed"
      >
        Próximo <ChevronRight size={18} />
      </button>
                    ) : (
                        <button
                            onClick={handleSubmit}
                            disabled={loading}
                            className="bg-green-600 text-white px-8 py-2 rounded-lg flex items-center gap-2 hover:bg-green-700 w-full justify-center disabled:opacity-50 disabled:cursor-not-allowed"
                        >
                            {loading ? 'Salvando...' : 'Ir para o Dashboard'}
                        </button>
                    )}
                </div>

            </div>
        </div>
    );
}
